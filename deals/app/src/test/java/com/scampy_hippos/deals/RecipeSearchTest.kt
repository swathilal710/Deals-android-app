package com.scampy_hippos.deals

import com.scampy_hippos.deals.data.database.FavoriteRecipeDao
import com.scampy_hippos.deals.data.model.Meal
import com.scampy_hippos.deals.data.model.MealResponse
import com.scampy_hippos.deals.data.remote.MealApiService
import com.scampy_hippos.deals.data.repository.RecipeRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.mockito.Mockito.mock
import java.io.IOException

class RecipeSearchTest {

    private class FakeMealApi(
        private val byName: List<Meal>? = null,
        private val byIngredient: List<Meal>? = null,
        private val nameFails: Boolean = false,
        private val ingredientFails: Boolean = false
    ) : MealApiService {
        var lastIngredient: String? = null

        override suspend fun searchRecipes(keyword: String): MealResponse {
            if (nameFails) throw IOException("offline")
            return MealResponse(byName)
        }

        override suspend fun filterByIngredient(ingredient: String): MealResponse {
            lastIngredient = ingredient
            if (ingredientFails) throw IOException("offline")
            return MealResponse(byIngredient)
        }

        override suspend fun lookupRecipe(mealId: String) = MealResponse(null)

        override suspend fun filterByCategory(category: String) = MealResponse(null)

        override suspend fun randomRecipe() = MealResponse(null)
    }

    private fun meal(id: String, title: String) = Meal(rawId = id, rawTitle = title)

    private fun repository(api: MealApiService) =
        RecipeRepository(mock(FavoriteRecipeDao::class.java), api)

    @Test
    fun nameMatchesComeFirstWithoutDuplicates() = runBlocking {
        val api = FakeMealApi(
            byName = listOf(meal("1", "Chicken Handi")),
            byIngredient = listOf(meal("1", "Chicken Handi"), meal("2", "Jerk Wings"))
        )
        assertEquals(listOf("1", "2"), repository(api).searchRecipes("chicken").map { it.idMeal })
    }

    @Test
    fun ingredientIsSentWithUnderscores() = runBlocking {
        val api = FakeMealApi()
        repository(api).searchRecipes("  Chicken   Breast ")
        assertEquals("chicken_breast", api.lastIngredient)
    }

    @Test
    fun oneFailedSearchStillReturnsTheOther() = runBlocking {
        val api = FakeMealApi(byIngredient = listOf(meal("2", "Jerk Wings")), nameFails = true)
        assertEquals(listOf("2"), repository(api).searchRecipes("chicken").map { it.idMeal })
    }

    @Test
    fun bothSearchesFailingThrows() {
        val api = FakeMealApi(nameFails = true, ingredientFails = true)
        assertThrows(IOException::class.java) { runBlocking { repository(api).searchRecipes("chicken") } }
    }

    @Test
    fun noMatchesGiveAnEmptyList() = runBlocking {
        assertEquals(emptyList<Meal>(), repository(FakeMealApi()).searchRecipes("zzz"))
    }
}

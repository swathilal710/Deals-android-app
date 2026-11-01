package com.scampy_hippos.deals

import com.scampy_hippos.deals.data.database.FavoriteRecipeDao
import com.scampy_hippos.deals.data.model.Meal
import com.scampy_hippos.deals.data.model.MealResponse
import com.scampy_hippos.deals.data.model.MealType
import com.scampy_hippos.deals.data.remote.MealApiService
import com.scampy_hippos.deals.data.repository.RecipeRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test
import org.mockito.Mockito.mock
import java.io.IOException

/** The home screen's Breakfast / Lunch / Dinner / Dessert buttons, which browse TheMealDB categories. */
class MealTypeTest {

    private fun meal(id: String) = Meal(rawId = id, rawTitle = "Recipe $id")
    private fun ids(meals: List<Meal>) = meals.map { it.idMeal }

    private class FakeMealApi(
        private val byCategory: Map<String, List<Meal>> = emptyMap(),
        private val failing: Set<String> = emptySet()
    ) : MealApiService {
        val browsed = mutableListOf<String>()

        override suspend fun searchRecipes(keyword: String) = MealResponse(null)
        override suspend fun filterByIngredient(ingredient: String) = MealResponse(null)
        override suspend fun lookupRecipe(mealId: String) = MealResponse(null)
        override suspend fun randomRecipe() = MealResponse(null)

        override suspend fun filterByCategory(category: String): MealResponse {
            synchronized(browsed) { browsed += category }
            if (category in failing) throw IOException("offline")
            return MealResponse(byCategory[category])
        }
    }

    private fun repository(api: MealApiService) = RecipeRepository(mock(FavoriteRecipeDao::class.java), api)

    // ------------------------------------------------------------------ recognising a meal type

    @Test
    fun aMealTypeWordIsRecognisedInAnyCapitals() {
        assertEquals(MealType.DESSERT, MealType.fromQuery("dessert"))
        assertEquals(MealType.BREAKFAST, MealType.fromQuery("  BREAKFAST "))
    }

    @Test
    fun anythingElseIsAnOrdinarySearch() {
        assertNull(MealType.fromQuery("chocolate dessert"))
        assertNull(MealType.fromQuery("chicken"))
        assertNull(MealType.fromQuery(""))
    }

    @Test
    fun everyMealTypeBrowsesAtLeastOneCategory() {
        MealType.entries.forEach { assert(it.categories.isNotEmpty()) { "${it.label} has no categories" } }
    }

    // ------------------------------------------------------------------ browsing

    @Test
    fun allOfAMealTypesCategoriesAreBrowsed() = runBlocking {
        val api = FakeMealApi()
        repository(api).recipesForMealType(MealType.DINNER)
        assertEquals(MealType.DINNER.categories.toSet(), api.browsed.toSet())
    }

    @Test
    fun categoriesAreMixedInTurnWithoutRepeats() = runBlocking {
        val api = FakeMealApi(
            byCategory = mapOf(
                "Starter" to listOf(meal("s1"), meal("s2"), meal("shared")),
                "Side" to listOf(meal("d1"), meal("shared")),
                "Vegetarian" to listOf(meal("v1")),
                "Pasta" to emptyList()
            )
        )
        assertEquals(listOf("s1", "d1", "v1", "s2", "shared"), ids(repository(api).recipesForMealType(MealType.LUNCH)))
    }

    @Test
    fun oneFailedCategoryStillShowsTheOthers() = runBlocking {
        val api = FakeMealApi(byCategory = mapOf("Beef" to listOf(meal("b1"))), failing = setOf("Chicken"))
        assertEquals(listOf("b1"), ids(repository(api).recipesForMealType(MealType.DINNER)))
    }

    @Test
    fun ifEveryCategoryFailsTheSearchShowsAnError() {
        val api = FakeMealApi(failing = setOf("Dessert"))
        assertThrows(IOException::class.java) { runBlocking { repository(api).recipesForMealType(MealType.DESSERT) } }
    }
}

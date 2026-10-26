package com.scampy_hippos.deals

import com.google.gson.Gson
import com.scampy_hippos.deals.data.model.LocalIngredient
import com.scampy_hippos.deals.data.model.MealResponse
import com.scampy_hippos.deals.data.model.toFavoriteEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MealParsingTest {

    private val gson = Gson()

    // Shaped like a real search.php response: unused slots are "" or null
    private val searchJson = """
        {"meals":[{
          "idMeal":"52772","strMeal":"Teriyaki Chicken Casserole",
          "strCategory":"Chicken","strArea":"Japanese",
          "strInstructions":"Preheat oven to 350.","strMealThumb":"https://example.com/t.jpg",
          "strYoutube":"",
          "strIngredient1":"soy sauce","strMeasure1":"3/4 cup",
          "strIngredient2":" water ","strMeasure2":" 1/2 cup ",
          "strIngredient3":"brown sugar","strMeasure3":null,
          "strIngredient4":"","strMeasure4":"",
          "strIngredient5":null,"strMeasure5":null
        }]}
    """.trimIndent()

    @Test
    fun parsesIngredientPairsAndSkipsEmptySlots() {
        val meal = gson.fromJson(searchJson, MealResponse::class.java).meals!!.single()

        assertEquals(
            listOf(
                LocalIngredient("soy sauce", "3/4 cup"),
                LocalIngredient("water", "1/2 cup"),
                LocalIngredient("brown sugar", "")
            ),
            meal.ingredients
        )
    }

    @Test
    fun favoriteKeepsIngredientsCategoryAndArea() {
        val meal = gson.fromJson(searchJson, MealResponse::class.java).meals!!.single()
        val favorite = meal.toFavoriteEntity()

        assertEquals("52772", favorite.mealId)
        assertEquals("Teriyaki Chicken Casserole", favorite.title)
        assertEquals("Chicken", favorite.category)
        assertEquals("Japanese", favorite.area)
        assertEquals(3, favorite.ingredients.size)
    }

    @Test
    fun partialMealFromFilterEndpointDoesNotCrash() {
        // filter.php only returns these three fields; explicit nulls must not leak into non-null getters
        val json = """{"meals":[{"strMeal":"Baked salmon","strMealThumb":"https://example.com/s.jpg","idMeal":"52959","strInstructions":null}]}"""
        val meal = gson.fromJson(json, MealResponse::class.java).meals!!.single()

        assertEquals("", meal.strInstructions)
        assertNull(meal.strCategory)
        assertTrue(meal.ingredients.isEmpty())
        assertEquals("Unknown", meal.toFavoriteEntity().category)
    }

    @Test
    fun noResultsGivesNullMeals() {
        assertNull(gson.fromJson("""{"meals":null}""", MealResponse::class.java).meals)
    }
}

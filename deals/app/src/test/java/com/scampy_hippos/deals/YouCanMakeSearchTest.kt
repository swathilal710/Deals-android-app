package com.scampy_hippos.deals

import com.scampy_hippos.deals.data.repository.RecipeRepository
import com.scampy_hippos.deals.data.repository.RecipeRepository.Companion.ingredientListQuery
import com.scampy_hippos.deals.data.repository.RecipeRepository.Companion.parseIngredientList
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Tapping "You can make..." searches for recipes using what's in the pantry. */
class YouCanMakeSearchTest {

    @Test
    fun `the pantry becomes a comma-separated search, in the order given`() {
        assertEquals("Eggs, Rice, Spinach", ingredientListQuery(listOf("Eggs", "Rice", "Spinach")))
    }

    @Test
    fun `only as many ingredients as get searched are included`() {
        val pantry = (1..8).map { "Item $it" }
        assertEquals(RecipeRepository.MAX_INGREDIENT_SEARCHES, ingredientListQuery(pantry).split(", ").size)
    }

    @Test
    fun `blank names and repeats are skipped`() {
        assertEquals("Eggs, Rice", ingredientListQuery(listOf(" Eggs ", "", "eggs", "Rice")))
    }

    @Test
    fun `an empty pantry gives no search`() {
        assertEquals("", ingredientListQuery(emptyList()))
    }

    @Test
    fun `a comma-separated search is read back as ingredients`() {
        assertEquals(listOf("Eggs", "Rice", "Spinach"), parseIngredientList("Eggs, Rice,Spinach"))
    }

    @Test
    fun `a single-ingredient pantry round-trips as an ordinary search`() {
        // One item has no comma, so it's a normal name + ingredient search
        assertNull(parseIngredientList(ingredientListQuery(listOf("Eggs"))))
    }

    @Test
    fun `ordinary searches are not ingredient lists`() {
        assertNull(parseIngredientList("chicken curry"))
        assertNull(parseIngredientList("eggs,"))
        assertNull(parseIngredientList(" , "))
    }
}

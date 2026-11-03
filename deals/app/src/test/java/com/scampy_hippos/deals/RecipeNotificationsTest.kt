package com.scampy_hippos.deals

import com.scampy_hippos.deals.data.database.FavoriteRecipeDao
import com.scampy_hippos.deals.data.database.RecipeNotificationDao
import com.scampy_hippos.deals.data.model.FavoriteRecipeEntity
import com.scampy_hippos.deals.data.model.Meal
import com.scampy_hippos.deals.data.model.MealResponse
import com.scampy_hippos.deals.data.model.RecipeNotificationEntity
import com.scampy_hippos.deals.data.model.toFavoriteEntity
import com.scampy_hippos.deals.data.remote.MealApiService
import com.scampy_hippos.deals.data.repository.RecipeNotificationRepository
import com.scampy_hippos.deals.data.repository.RecipeRepository
import com.scampy_hippos.deals.ui.coverapp.receivedLabel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecipeNotificationsTest {

    // --- Fakes ---

    private class FakeNotificationDao : RecipeNotificationDao {
        val rows = MutableStateFlow<List<RecipeNotificationEntity>>(emptyList())
        private var nextId = 1L

        override fun getAll(): Flow<List<RecipeNotificationEntity>> =
            rows.map { list -> list.sortedWith(compareByDescending<RecipeNotificationEntity> { it.receivedAt }.thenByDescending { it.id }) }
        override fun unseenCount(): Flow<Int> = rows.map { list -> list.count { !it.seen } }
        override suspend fun getPending() = rows.value.filter { it.mealId == "" }
        override suspend fun getSuggestedMealIds() = rows.value.map { it.mealId }.filter { it != "" }
        override suspend fun insert(suggestion: RecipeNotificationEntity): Long {
            val row = suggestion.copy(id = nextId++)
            rows.value = rows.value + row
            return row.id
        }
        override suspend fun update(suggestion: RecipeNotificationEntity) {
            rows.value = rows.value.map { if (it.id == suggestion.id) suggestion else it }
        }
        override suspend fun markAllSeen() {
            rows.value = rows.value.map { it.copy(seen = true) }
        }
        override suspend fun deleteById(id: Long) {
            rows.value = rows.value.filter { it.id != id }
        }
        override suspend fun clearAll() {
            rows.value = emptyList()
        }
        override suspend fun trimTo(keep: Int) {
            rows.value = getAll().first().take(keep)
        }
    }

    /** randomRecipe() hands out [meals] in turn, or fails when [offline]. */
    private class FakeMealApi(private val meals: List<Meal>) : MealApiService {
        var offline = false
        private var next = 0
        override suspend fun randomRecipe(): MealResponse {
            if (offline) throw java.io.IOException("offline")
            return MealResponse(listOf(meals[next++ % meals.size]))
        }
        override suspend fun searchRecipes(keyword: String) = MealResponse(null)
        override suspend fun filterByIngredient(ingredient: String) = MealResponse(null)
        override suspend fun lookupRecipe(mealId: String) = MealResponse(null)
        override suspend fun filterByCategory(category: String) = MealResponse(null)
    }

    private object NoFavourites : FavoriteRecipeDao {
        override fun getAllFavorites(): Flow<List<FavoriteRecipeEntity>> = flowOf(emptyList())
        override fun isRecipeFavorite(id: String): Flow<Boolean> = flowOf(false)
        override suspend fun insertFavorite(recipe: FavoriteRecipeEntity) = Unit
        override suspend fun deleteFavoriteById(id: String) = Unit
    }

    private fun meal(id: String, title: String) =
        Meal(rawId = id, rawTitle = title, rawThumbnail = "https://img/$id.jpg", strCategory = "Chicken", strArea = "Japanese")

    private fun repository(dao: RecipeNotificationDao, api: MealApiService) =
        RecipeNotificationRepository(dao, RecipeRepository(NoFavourites, api))

    // --- Tests ---

    @Test
    fun eachNotificationGetsItsOwnRandomRecipe() = runBlocking {
        val dao = FakeNotificationDao()
        val repo = repository(dao, FakeMealApi(listOf(meal("1", "Teriyaki"), meal("2", "Curry"), meal("3", "Tacos"))))

        repo.addPending()
        repo.addPending()
        val stillWaiting = repo.fillPending()

        assertEquals(0, stillWaiting)
        val rows = dao.rows.value
        assertEquals(2, rows.size)
        assertTrue(rows.none { it.isPending })
        assertEquals("two different recipes", 2, rows.map { it.mealId }.toSet().size)
        assertEquals(2, repo.unseenCount.first())
    }

    @Test
    fun offlineNotificationsWaitAndAreFilledLater() = runBlocking {
        val dao = FakeNotificationDao()
        val api = FakeMealApi(listOf(meal("1", "Teriyaki")))
        val repo = repository(dao, api)

        api.offline = true
        repo.addPending()
        assertEquals(1, repo.fillPending())
        assertTrue(dao.rows.value.single().isPending)

        api.offline = false
        assertEquals(0, repo.fillPending())
        assertEquals("Teriyaki", dao.rows.value.single().title)
    }

    @Test
    fun avoidsRepeatingEarlierSuggestionsWhenItCan() {
        assertEquals(listOf("3", "1"), RecipeNotificationRepository.pickFresh(listOf("1", "3", "3", ""), setOf("1")))
    }

    @Test
    fun openingTheScreenClearsTheDotAndOldOnesDropOff() = runBlocking {
        val dao = FakeNotificationDao()
        val repo = repository(dao, FakeMealApi(listOf(meal("1", "Teriyaki"))))

        repeat(RecipeNotificationRepository.MAX_KEPT + 5) { repo.addPending() }
        assertEquals(RecipeNotificationRepository.MAX_KEPT, dao.rows.value.size)

        repo.markAllSeen()
        assertEquals(0, repo.unseenCount.first())
    }

    @Test
    fun suggestionOpensAsAFullRecipe() {
        val notification = RecipeNotificationEntity(id = 7, mealId = "52772", title = "Teriyaki", category = "Chicken")
        val recipe = notification.toFavoriteEntity()
        assertEquals("52772", recipe.mealId)
        assertEquals("Teriyaki", recipe.title)
        assertFalse(notification.isPending)
    }

    @Test
    fun timeLabels() {
        val now = 1_000_000_000_000L
        val minute = 60_000L
        assertEquals("Just now", receivedLabel(now - 10_000, now))
        assertEquals("5 min ago", receivedLabel(now - 5 * minute, now))
        assertEquals("3 h ago", receivedLabel(now - 3 * 60 * minute, now))
        assertEquals("Yesterday", receivedLabel(now - 30 * 60 * minute, now))
    }
}

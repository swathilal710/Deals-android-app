package com.scampy_hippos.deals.data.repository

import com.scampy_hippos.deals.data.database.RecipeNotificationDao
import com.scampy_hippos.deals.data.model.RecipeNotificationEntity
import com.scampy_hippos.deals.data.model.withRecipe
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The cover app's Notifications screen. Each push notification adds a recipe suggestion here, so
 * "You have a new recipe suggestion" always leads to a real recipe if someone looks.
 */
@Singleton
class RecipeNotificationRepository @Inject constructor(
    private val dao: RecipeNotificationDao,
    private val recipeRepository: RecipeRepository
) {

    val notifications: Flow<List<RecipeNotificationEntity>> = dao.getAll()

    /** For the dot on the bell. */
    val unseenCount: Flow<Int> = dao.unseenCount()

    /** Records a new notification. Its recipe is picked by [fillPending]. */
    suspend fun addPending() {
        dao.insert(RecipeNotificationEntity())
        dao.trimTo(MAX_KEPT)
    }

    /**
     * Gives every waiting notification a random recipe, avoiding ones already suggested.
     * Returns how many are still waiting (non-zero when offline).
     */
    suspend fun fillPending(): Int {
        val pending = dao.getPending()
        if (pending.isEmpty()) return 0

        val used = dao.getSuggestedMealIds().toMutableSet()
        // A few extra in case some are repeats
        val meals = runCatching { recipeRepository.randomRecipes(pending.size + EXTRA_RANDOM) }
            .getOrDefault(emptyList())
        val fresh = pickFresh(meals.map { it.idMeal }, used)
            .mapNotNull { id -> meals.firstOrNull { it.idMeal == id } }

        pending.zip(fresh).forEach { (notification, meal) ->
            dao.update(notification.withRecipe(meal))
            used += meal.idMeal
        }
        return pending.size - minOf(pending.size, fresh.size)
    }

    suspend fun markAllSeen() = dao.markAllSeen()

    suspend fun remove(id: Long) = dao.deleteById(id)

    suspend fun clearAll() = dao.clearAll()

    companion object {
        /** Older notifications drop off, like a real app's inbox. */
        const val MAX_KEPT = 30
        private const val EXTRA_RANDOM = 2

        /**
         * [candidates] without repeats, preferring ones not already [used]. Repeats are only
         * allowed as a last resort, so a notification never stays empty just because of them.
         */
        fun pickFresh(candidates: List<String>, used: Set<String>): List<String> {
            val distinct = candidates.filter { it.isNotBlank() }.distinct()
            return distinct.filter { it !in used } + distinct.filter { it in used }
        }
    }
}

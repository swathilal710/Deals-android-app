package com.scampy_hippos.deals.data.database

import androidx.room.*
import com.scampy_hippos.deals.data.model.RecipeNotificationEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RecipeNotificationDao {

    @Query("SELECT * FROM recipe_notifications ORDER BY receivedAt DESC, id DESC")
    fun getAll(): Flow<List<RecipeNotificationEntity>>

    @Query("SELECT COUNT(*) FROM recipe_notifications WHERE seen = 0")
    fun unseenCount(): Flow<Int>

    @Query("SELECT * FROM recipe_notifications WHERE mealId = ''")
    suspend fun getPending(): List<RecipeNotificationEntity>

    @Query("SELECT mealId FROM recipe_notifications WHERE mealId != ''")
    suspend fun getSuggestedMealIds(): List<String>

    @Insert
    suspend fun insert(suggestion: RecipeNotificationEntity): Long

    @Update
    suspend fun update(suggestion: RecipeNotificationEntity)

    @Query("UPDATE recipe_notifications SET seen = 1 WHERE seen = 0")
    suspend fun markAllSeen()

    @Query("DELETE FROM recipe_notifications WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM recipe_notifications")
    suspend fun clearAll()

    /** Keeps only the newest [keep] suggestions. */
    @Query("DELETE FROM recipe_notifications WHERE id NOT IN (SELECT id FROM recipe_notifications ORDER BY receivedAt DESC, id DESC LIMIT :keep)")
    suspend fun trimTo(keep: Int)
}

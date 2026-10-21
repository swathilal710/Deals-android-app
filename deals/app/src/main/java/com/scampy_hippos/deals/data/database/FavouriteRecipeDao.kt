package com.scampy_hippos.deals.data.database

import androidx.room.*
import com.scampy_hippos.deals.data.model.FavoriteRecipeEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoriteRecipeDao {

    @Query("SELECT * FROM favorite_recipes ORDER BY savedAtTimestamp DESC")
    fun getAllFavorites(): Flow<List<FavoriteRecipeEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM favorite_recipes WHERE mealId = :id)")
    fun isRecipeFavorite(id: String): Flow<Boolean>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorite(recipe: FavoriteRecipeEntity)

    @Query("DELETE FROM favorite_recipes WHERE mealId = :id")
    suspend fun deleteFavoriteById(id: String)
}
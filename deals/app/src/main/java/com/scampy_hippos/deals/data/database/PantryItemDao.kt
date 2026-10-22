package com.scampy_hippos.deals.data.database

import androidx.room.*
import com.scampy_hippos.deals.data.model.PantryItemEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PantryItemDao {

    @Query("SELECT * FROM pantry_items ORDER BY ingredientName ASC")
    fun getAllPantryItems(): Flow<List<PantryItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPantryItem(item: PantryItemEntity)

    @Update
    suspend fun updatePantryItem(item: PantryItemEntity)

    @Delete
    suspend fun removePantryItem(item: PantryItemEntity)

    @Query("DELETE FROM pantry_items")
    suspend fun clearPantry()
}

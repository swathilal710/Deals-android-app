package com.scampy_hippos.deals.data.database

import androidx.room.*
import com.scampy_hippos.deals.data.model.MyRecipeEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MyRecipeDao {

    @Query("SELECT * FROM my_recipes ORDER BY updatedAt DESC, id DESC")
    fun getAll(): Flow<List<MyRecipeEntity>>

    @Query("SELECT * FROM my_recipes WHERE id = :id")
    suspend fun getById(id: Long): MyRecipeEntity?

    @Insert
    suspend fun insert(recipe: MyRecipeEntity): Long

    @Update
    suspend fun update(recipe: MyRecipeEntity)

    @Query("DELETE FROM my_recipes WHERE id = :id")
    suspend fun deleteById(id: Long)
}

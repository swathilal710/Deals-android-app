package com.scampy_hippos.deals.data.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.scampy_hippos.deals.data.model.FavouriteItem
import kotlinx.coroutines.flow.Flow

@Dao
interface FavouriteDao {
    @Query("SELECT * FROM favourites")
    fun getFavouriteItems(): Flow<List<FavouriteItem>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavourite(favoriteItem: FavouriteItem)

    @Delete
    suspend fun removeFavourite(favoriteItem: FavouriteItem)
}
package com.scampy_hippos.deals.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.scampy_hippos.deals.data.model.UploadedFile
import com.scampy_hippos.deals.data.model.User
import com.scampy_hippos.deals.data.model.CartItemEntity
import com.scampy_hippos.deals.data.model.FavouriteItem
import com.scampy_hippos.deals.data.model.FavoriteRecipeEntity
import com.scampy_hippos.deals.data.model.PantryItemEntity
import com.scampy_hippos.deals.data.model.RecipeTypeConverters

@Database(
    entities = [
        User::class,
        UploadedFile::class,
        CartItemEntity::class,
        FavouriteItem::class,
        FavoriteRecipeEntity::class,
        PantryItemEntity::class
    ],
    version = 7,
    exportSchema = false
)
@TypeConverters(RecipeTypeConverters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun uploadedFileDao(): UploadedFileDao
    abstract fun cartItemDao(): CartItemDao
    abstract fun favouriteDao(): FavouriteDao
    abstract fun favoriteRecipeDao(): FavoriteRecipeDao
    abstract fun pantryItemDao(): PantryItemDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "auth_database"
                )
                    .fallbackToDestructiveMigration(true)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}


package com.scampy_hippos.deals.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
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
    version = 8,
    exportSchema = false
)
// TODO(database): Review before real users have data on their phones.
//  1. fallbackToDestructiveMigration(true) below deletes EVERY table when the version changes
//     without a migration - including User and UploadedFile, not just the cover-app tables.
//     Add Migration / AutoMigration steps for each version bump once data matters.
//  2. Consider splitting into two databases: a cover database (cart, pantry, favourites) that
//     can keep the destructive fallback and change freely, and a secure database (users,
//     uploaded files) with proper migrations that can be wiped on logout or encrypted on its own.
//     The split resets local data once.
@TypeConverters(RecipeTypeConverters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun uploadedFileDao(): UploadedFileDao
    abstract fun cartItemDao(): CartItemDao
    abstract fun favouriteDao(): FavouriteDao
    abstract fun favoriteRecipeDao(): FavoriteRecipeDao
    abstract fun pantryItemDao(): PantryItemDao

    companion object {
        /** Adds pantry units without wiping the database (the destructive fallback would). */
        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE pantry_items ADD COLUMN unit TEXT NOT NULL DEFAULT ''")
            }
        }

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "auth_database"
                )
                    .addMigrations(MIGRATION_7_8)
                    .fallbackToDestructiveMigration(true)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}


package com.scampy_hippos.deals.di

import android.content.Context
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.scampy_hippos.deals.data.database.AppDatabase
import com.scampy_hippos.deals.data.database.CartItemDao
import com.scampy_hippos.deals.data.database.FavoriteRecipeDao
import com.scampy_hippos.deals.data.database.FavouriteDao
import com.scampy_hippos.deals.data.database.MyRecipeDao
import com.scampy_hippos.deals.data.database.PantryItemDao
import com.scampy_hippos.deals.data.database.RecipeNotificationDao
import com.scampy_hippos.deals.data.database.UploadedFileDao
import com.scampy_hippos.deals.data.database.UserDao
import com.scampy_hippos.deals.data.local.PasscodeManager
import com.scampy_hippos.deals.data.remote.MealApiService
import com.scampy_hippos.deals.data.remote.RetrofitClient
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * App-wide dependencies. The database and API client still come from AppDatabase.getDatabase and
 * RetrofitClient, which already guarantee a single instance each.
 */
@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideFirebaseAuth(): FirebaseAuth = Firebase.auth

    // Firestore is intentionally NOT provided here. Logout terminates it to wipe the offline cache,
    // so repositories fetch Firebase.firestore("scampiehipposdeals") on every use instead of holding one.

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
        AppDatabase.getDatabase(context)

    @Provides fun provideUserDao(db: AppDatabase): UserDao = db.userDao()
    @Provides fun provideUploadedFileDao(db: AppDatabase): UploadedFileDao = db.uploadedFileDao()
    @Provides fun provideCartItemDao(db: AppDatabase): CartItemDao = db.cartItemDao()
    @Provides fun provideFavouriteDao(db: AppDatabase): FavouriteDao = db.favouriteDao()
    @Provides fun provideFavoriteRecipeDao(db: AppDatabase): FavoriteRecipeDao = db.favoriteRecipeDao()
    @Provides fun providePantryItemDao(db: AppDatabase): PantryItemDao = db.pantryItemDao()
    @Provides fun provideRecipeNotificationDao(db: AppDatabase): RecipeNotificationDao = db.recipeNotificationDao()
    @Provides fun provideMyRecipeDao(db: AppDatabase): MyRecipeDao = db.myRecipeDao()

    @Provides
    @Singleton
    fun provideMealApiService(): MealApiService = RetrofitClient.apiService

    @Provides
    @Singleton
    fun providePasscodeManager(@ApplicationContext context: Context): PasscodeManager =
        PasscodeManager(context)
}

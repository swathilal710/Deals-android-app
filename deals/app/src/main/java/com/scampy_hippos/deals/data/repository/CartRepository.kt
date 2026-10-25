package com.scampy_hippos.deals.data.repository

import com.scampy_hippos.deals.data.remote.MealApiService
import javax.inject.Inject
import com.scampy_hippos.deals.data.database.CartItemDao
import com.scampy_hippos.deals.data.database.FavoriteRecipeDao
import com.scampy_hippos.deals.data.database.PantryItemDao
import com.scampy_hippos.deals.data.model.CartItemEntity
import com.scampy_hippos.deals.data.model.FavoriteRecipeEntity
import com.scampy_hippos.deals.data.model.Meal
import com.scampy_hippos.deals.data.model.PantryItemEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class CartRepository @Inject constructor(
    private val favoriteRecipeDao: FavoriteRecipeDao,
    private val cartItemDao: CartItemDao,
    private val pantryItemDao: PantryItemDao,
    private val apiService: MealApiService
) {

    // ==========================================
    // 1. RECIPE NETWORK OPERATIONS
    // ==========================================

    /**
     * Searches for online recipes matching a keyword string via the Retrofit client.
     * Drops entries without an id - they can't be favourited (it's the Room primary key).
     */
    suspend fun searchRecipes(keyword: String): List<Meal>? {
        return withContext(Dispatchers.IO) {
            apiService.searchRecipes(keyword).meals?.filter { it.idMeal.isNotBlank() }
        }
    }

    // ==========================================
    // 2. FAVORITE RECIPES DATABASE OPERATIONS
    // ==========================================

    /**
     * Real-time stream tracking every recipe the user has saved as a favorite.
     */
    val allFavoriteRecipes: Flow<List<FavoriteRecipeEntity>> = favoriteRecipeDao.getAllFavorites()

    /**
     * Observes whether an individual recipe has already been favorited by its unique string id.
     */
    fun checkIsFavorite(mealId: String): Flow<Boolean> {
        return favoriteRecipeDao.isRecipeFavorite(mealId)
    }

    /**
     * Saves a full formatted recipe object into your Room database.
     */
    suspend fun saveToFavorites(recipe: FavoriteRecipeEntity) {
        withContext(Dispatchers.IO) {
            favoriteRecipeDao.insertFavorite(recipe)
        }
    }

    /**
     * Removes a recipe from the local favorites table using its unique id.
     */
    suspend fun removeFromFavorites(mealId: String) {
        withContext(Dispatchers.IO) {
            favoriteRecipeDao.deleteFavoriteById(mealId)
        }
    }

    // ==========================================
    // 3. SHOPPING CART ITEM OPERATIONS
    // ==========================================

    /**
     * Observes the dynamic checklist of ingredients added into the shopping cart table.
     */
    val cartItems: Flow<List<CartItemEntity>> = cartItemDao.getCartItems()

    /**
     * Inserts or updates an individual ingredient line item into the shopping cart.
     */
    suspend fun addItemToCart(cartItem: CartItemEntity) {
        withContext(Dispatchers.IO) {
            cartItemDao.insertSingleCartItem(cartItem)
        }
    }

    /**
     * Takes an ingredient collection from a favorite recipe and unpacks them cleanly
     * to save the whole batch to the database at once.
     */
    suspend fun addIngredientsToCart(recipe: FavoriteRecipeEntity) {
        withContext(Dispatchers.IO) {
            val itemsToInsert = recipe.ingredients.map { ingredient ->
                CartItemEntity(
                    ingredientName = ingredient.name,
                    measure = ingredient.measure,
                    sourceMealTitle = recipe.title,
                    isChecked = false
                )
            }
            if (itemsToInsert.isNotEmpty()) {
                cartItemDao.insertCartItems(itemsToInsert)
            }
        }
    }

    /**
     * Updates an item's current state (e.g., toggling its checkmark selection in the UI).
     */
    suspend fun updateCartItem(cartItem: CartItemEntity) {
        withContext(Dispatchers.IO) {
            cartItemDao.updateCartItem(cartItem)
        }
    }

    /**
     * Removes a specific item entry cleanly from your shopping cart checklist table.
     */
    suspend fun removeItemFromCart(cartItem: CartItemEntity) {
        withContext(Dispatchers.IO) {
            cartItemDao.removeCartItem(cartItem)
        }
    }

    /**
     * Wipes out all active items inside the user's checklist.
     */
    suspend fun clearCart() {
        withContext(Dispatchers.IO) {
            cartItemDao.clearAllCartItems()
        }
    }
    // ==========================================
    // 4. PANTRY ITEM OPERATIONS
    // ==========================================

    /**
     * Observes the dynamic inventory of food items the user has at home.
     */
    val pantryItems: Flow<List<PantryItemEntity>> = pantryItemDao.getAllPantryItems()

    /**
     * Saves a new item or updates an existing item tracking quantity inside the pantry table.
     */
    suspend fun addItemToPantry(item: PantryItemEntity) {
        withContext(Dispatchers.IO) {
            pantryItemDao.insertPantryItem(item)
        }
    }

    /**
     * Modifies stock details or changes existing quantities inside the database tracking.
     */
    suspend fun updatePantryItem(item: PantryItemEntity) {
        withContext(Dispatchers.IO) {
            pantryItemDao.updatePantryItem(item)
        }
    }

    /**
     * Deletes an item row out of your local pantry inventory checklist.
     */
    suspend fun removeItemFromPantry(item: PantryItemEntity) {
        withContext(Dispatchers.IO) {
            pantryItemDao.removePantryItem(item)
        }
    }

    /**
     * Completely sweeps all records out of your active stock tracking grid.
     */
    suspend fun clearPantry() {
        withContext(Dispatchers.IO) {
            pantryItemDao.clearPantry()
        }
    }
}

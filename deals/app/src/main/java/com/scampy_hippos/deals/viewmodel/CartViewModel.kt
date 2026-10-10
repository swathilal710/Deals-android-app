package com.scampy_hippos.deals.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.scampy_hippos.deals.data.database.AppDatabase
import com.scampy_hippos.deals.data.model.ProductItem
import com.scampy_hippos.deals.data.model.FavouriteItem
import com.scampy_hippos.deals.data.repository.CartRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CartViewModel(application: Application) : AndroidViewModel(application) {

    // 1. Initialize Database, DAOs, and Repository (Updated to pass database.favouriteDao())
    private val database = AppDatabase.getDatabase(application)
    private val repository = CartRepository(application, database.cartDao(), database.favouriteDao())

    // 2. State for the CSV Product Catalog (Exposed safely as a read-only StateFlow)
    private val _catalogItems = MutableStateFlow<List<ProductItem>>(emptyList())
    val catalogItems: StateFlow<List<ProductItem>> = _catalogItems.asStateFlow()

    // 3. State for the Active Cart Items (Observed straight from the Room Database Flow)
    val cartItems: StateFlow<List<ProductItem>> = repository.cartItems
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // 4. State for the Favourite Items (Observed straight from the Room Database Flow)
    val favouriteItems: StateFlow<List<FavouriteItem>> = repository.favoriteItems
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    init {
        // Automatically fetch data from your CSV file when the ViewModel starts up
        loadProductCatalog()
    }

    /**
     * Loads the products out of your local CSV asset file into memory.
     */
    private fun loadProductCatalog() {
        viewModelScope.launch {
            val products = repository.loadCatalogFromCsv("data.csv")
            _catalogItems.value = products
        }
    }

    /**
     * Call this when a user clicks "Add to Cart" on an item in your UI.
     */
    fun addItemToCart(product: ProductItem) {
        viewModelScope.launch {
            repository.addItemToCart(product)
        }
    }

    /**
     * Call this when a user removes a product row from their cart summary.
     */
    fun removeItemFromCart(product: ProductItem) {
        viewModelScope.launch {
            repository.removeItemFromCart(product)
        }
    }

    /**
     * Call this when a user adds a product from the catalog to their favourites list.
     */
    fun addItemToFavourites(product: ProductItem) {
        viewModelScope.launch {
            val favourite = FavouriteItem(
                productImage = product.productImage,
                brand = product.brand,
                title = product.title,
                description = product.description,
                packageSizing = product.packageSizing,
                uom = product.uom,
                pricing = product.pricing,
                category = product.category
            )
            repository.addItemToFavorites(favourite)
        }
    }

    /**
     * Call this when a user removes an item from their favourites section.
     */
    fun removeItemFromFavourites(favourite: FavouriteItem) {
        viewModelScope.launch {
            repository.removeItemFromFavorites(favourite)
        }
    }
}
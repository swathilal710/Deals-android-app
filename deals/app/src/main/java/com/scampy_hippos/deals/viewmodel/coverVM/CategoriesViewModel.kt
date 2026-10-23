package com.scampy_hippos.deals.viewmodel.coverVM

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class CategoriesViewModel : ViewModel() {
    private val _categories = MutableStateFlow<List<String>>(emptyList())
    val categories = _categories.asStateFlow()

    init {
        loadFoodCategories()
    }

    private fun loadFoodCategories() {
        viewModelScope.launch {
            // Target specific Retrofit client endpoints like apiService.getCategories()
        }
    }
}

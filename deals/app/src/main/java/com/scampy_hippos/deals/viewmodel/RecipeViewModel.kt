package com.scampy_hippos.deals.viewmodel

import androidx.lifecycle.viewModelScope
import com.scampy_hippos.deals.data.model.Meal
import com.scampy_hippos.deals.data.repository.RecipeRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class RecipeViewModel : ViewModel() {
    private val repository = RecipeRepository()

    // Observable states the View listens to
    private val _recipes = MutableStateFlow<List<Meal>?>(emptyList())
    val recipes = _recipes.asStateFlow()

    fun search(keyword: String) {
        viewModelScope.launch {
            val result = repository.searchRecipes(keyword)
            _recipes.value = result
        }
    }
}
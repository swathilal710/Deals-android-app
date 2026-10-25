package com.scampy_hippos.deals.viewmodel.coverVM

import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.scampy_hippos.deals.data.model.Meal
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

// Add dynamic entities to Room tracking files whenever a item details card is loaded
@HiltViewModel
class RecentRecipesViewModel @Inject constructor() : ViewModel() {
    private val _recentRecipes = MutableStateFlow<List<Meal>>(emptyList())
    val recentRecipes = _recentRecipes.asStateFlow()

    fun markRecipeAsViewed(meal: Meal) {
        // Implementation will interact with a Recents Dao or Local variable tracking
    }
}

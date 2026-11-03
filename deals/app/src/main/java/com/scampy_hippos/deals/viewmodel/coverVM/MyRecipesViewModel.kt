package com.scampy_hippos.deals.viewmodel.coverVM

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.scampy_hippos.deals.data.model.MyRecipeDraft
import com.scampy_hippos.deals.data.model.MyRecipeEntity
import com.scampy_hippos.deals.data.repository.MyRecipeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** My Recipes list and the add / edit form. */
@HiltViewModel
class MyRecipesViewModel @Inject constructor(
    private val repository: MyRecipeRepository
) : ViewModel() {

    val recipes: StateFlow<List<MyRecipeEntity>> = repository.recipes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Loads recipe [id] for editing; [onLoaded] gets null if it no longer exists. */
    fun load(id: Long, onLoaded: (MyRecipeEntity?) -> Unit) {
        viewModelScope.launch { onLoaded(repository.get(id)) }
    }

    /** [onSaved] gets the saved recipe, or null if it couldn't be saved. */
    fun save(id: Long?, draft: MyRecipeDraft, onSaved: (MyRecipeEntity?) -> Unit) {
        viewModelScope.launch { onSaved(repository.save(id, draft)) }
    }

    fun delete(id: Long, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            repository.delete(id)
            onDeleted()
        }
    }
}

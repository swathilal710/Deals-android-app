package com.scampy_hippos.deals.viewmodel.coverVM

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.scampy_hippos.deals.data.model.RecipeNotificationEntity
import com.scampy_hippos.deals.data.repository.RecipeNotificationRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** The cover app's Notifications screen, and the dot on every cover screen's bell. */
@HiltViewModel
class RecipeNotificationsViewModel @Inject constructor(
    private val repository: RecipeNotificationRepository
) : ViewModel() {

    val notifications: StateFlow<List<RecipeNotificationEntity>> = repository.notifications
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val unseenCount: StateFlow<Int> = repository.unseenCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    private val _isFetching = MutableStateFlow(false)
    /** True while waiting notifications are getting their recipes. */
    val isFetching: StateFlow<Boolean> = _isFetching.asStateFlow()

    /** Call when the screen opens: clears the bell's dot and fetches any recipes still missing. */
    fun onScreenOpened() {
        viewModelScope.launch { repository.markAllSeen() }
        fetchMissingRecipes()
    }

    fun fetchMissingRecipes() {
        if (_isFetching.value) return
        viewModelScope.launch {
            _isFetching.value = true
            try {
                repository.fillPending()
            } finally {
                _isFetching.value = false
            }
        }
    }

    fun remove(id: Long) {
        viewModelScope.launch { repository.remove(id) }
    }

    fun clearAll() {
        viewModelScope.launch { repository.clearAll() }
    }
}

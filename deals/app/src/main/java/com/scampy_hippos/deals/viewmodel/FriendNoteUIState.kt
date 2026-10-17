package com.scampy_hippos.deals.viewmodel

/**
 * Represents the unified UI state for the friend notes feature.
 */
data class FriendNoteUiState(
    val noteText: String = "",
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
    val isSaveSuccess: Boolean = false
)

package com.scampy_hippos.deals

import com.scampy_hippos.deals.data.database.FavoriteRecipeDao
import com.scampy_hippos.deals.data.model.MealResponse
import com.scampy_hippos.deals.data.remote.MealApiService
import com.scampy_hippos.deals.data.repository.RecipeRepository
import com.scampy_hippos.deals.viewmodel.coverVM.HomeUiState
import com.scampy_hippos.deals.viewmodel.coverVM.HomeViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.mockito.Mockito.mock

/** Leaving the Search screen wipes the search (HomeViewModel outlives the screen). */
@OptIn(ExperimentalCoroutinesApi::class)
class SearchResetTest {

    /** Every request hangs until cancelled, like a very slow connection. */
    private class HangingMealApi : MealApiService {
        override suspend fun searchRecipes(keyword: String): MealResponse = awaitCancellation()
        override suspend fun filterByIngredient(ingredient: String): MealResponse = awaitCancellation()
        override suspend fun lookupRecipe(mealId: String): MealResponse = awaitCancellation()
        override suspend fun filterByCategory(category: String): MealResponse = awaitCancellation()
        override suspend fun randomRecipe(): MealResponse = awaitCancellation()
    }

    private fun repository() = RecipeRepository(mock(FavoriteRecipeDao::class.java), HangingMealApi())

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `clearing empties the box and the results`() {
        val viewModel = HomeViewModel(repository())
        viewModel.onSearchQueryChanged("eggs")

        viewModel.clearSearch()

        assertEquals(HomeUiState(), viewModel.uiState.value)
    }

    @Test
    fun `clearing cancels a search still running, so its results never appear`() {
        val viewModel = HomeViewModel(repository())
        viewModel.onSearchQueryChanged("slow")
        viewModel.executeSearch()
        assertEquals(true, viewModel.uiState.value.isLoading)

        viewModel.clearSearch()

        assertEquals(HomeUiState(), viewModel.uiState.value)
    }
}

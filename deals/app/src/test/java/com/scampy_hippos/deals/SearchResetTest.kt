package com.scampy_hippos.deals

import com.scampy_hippos.deals.data.database.FavoriteRecipeDao
import com.scampy_hippos.deals.data.database.MyRecipeDao
import com.scampy_hippos.deals.data.model.MyRecipeEntity
import com.scampy_hippos.deals.data.model.MealResponse
import com.scampy_hippos.deals.data.remote.MealApiService
import com.scampy_hippos.deals.data.repository.MyRecipeRepository
import com.scampy_hippos.deals.data.repository.RecipeRepository
import com.scampy_hippos.deals.viewmodel.coverVM.HomeUiState
import com.scampy_hippos.deals.viewmodel.coverVM.HomeViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.flowOf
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

    /** No recipes of the user's own. */
    private object NoMyRecipes : MyRecipeDao {
        override fun getAll() = flowOf(emptyList<MyRecipeEntity>())
        override suspend fun getById(id: Long): MyRecipeEntity? = null
        override suspend fun insert(recipe: MyRecipeEntity) = 0L
        override suspend fun update(recipe: MyRecipeEntity) = Unit
        override suspend fun deleteById(id: Long) = Unit
    }

    private fun viewModel(myRecipes: MyRecipeDao = NoMyRecipes) = HomeViewModel(repository(), MyRecipeRepository(myRecipes))

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `clearing empties the box and the results`() {
        val viewModel = viewModel()
        viewModel.onSearchQueryChanged("eggs")

        viewModel.clearSearch()

        assertEquals(HomeUiState(), viewModel.uiState.value)
    }

    @Test
    fun `clearing cancels a search still running, so its results never appear`() {
        val viewModel = viewModel()
        viewModel.onSearchQueryChanged("slow")
        viewModel.executeSearch()
        assertEquals(true, viewModel.uiState.value.isLoading)

        viewModel.clearSearch()

        assertEquals(HomeUiState(), viewModel.uiState.value)
    }

    @Test
    fun `my recipes show straight away, while TheMealDB is still loading`() {
        val soup = MyRecipeEntity(id = 1, title = "Mom's Chicken Soup")
        val viewModel = viewModel(object : MyRecipeDao by NoMyRecipes {
            override fun getAll() = flowOf(listOf(soup, MyRecipeEntity(id = 2, title = "Lemon Cake")))
        })
        viewModel.onSearchQueryChanged("chicken")
        viewModel.executeSearch()

        assertEquals(true, viewModel.uiState.value.isLoading)
        assertEquals(listOf(soup), viewModel.uiState.value.myRecipeResults)

        viewModel.clearSearch()
        assertEquals(emptyList<MyRecipeEntity>(), viewModel.uiState.value.myRecipeResults)
    }

    @Test
    fun `the safety-app code finds nothing and never asks TheMealDB`() {
        val soup = MyRecipeEntity(id = 1, title = "5432 Soup")
        val viewModel = viewModel(object : MyRecipeDao by NoMyRecipes {
            override fun getAll() = flowOf(listOf(soup))
        })
        viewModel.onSearchQueryChanged(" 5432 ")
        viewModel.executeSearch()

        // HangingMealApi would leave it loading forever if it were asked
        val state = viewModel.uiState.value
        assertEquals(false, state.isLoading)
        assertEquals("5432", state.searchedQuery)
        assertEquals(emptyList<MyRecipeEntity>(), state.myRecipeResults)
        assertEquals(true, state.searchResults.isEmpty())
    }
}

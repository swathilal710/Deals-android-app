package com.scampy_hippos.deals

import com.scampy_hippos.deals.data.database.MyRecipeDao
import com.scampy_hippos.deals.data.model.LocalIngredient
import com.scampy_hippos.deals.data.model.MyRecipeDraft
import com.scampy_hippos.deals.data.model.MyRecipeEntity
import com.scampy_hippos.deals.data.model.myRecipeIdOf
import com.scampy_hippos.deals.data.model.myRecipeMealId
import com.scampy_hippos.deals.data.model.toFavoriteEntity
import com.scampy_hippos.deals.data.repository.MyRecipeRepository
import com.scampy_hippos.deals.ui.coverapp.instructionSteps
import com.scampy_hippos.deals.ui.coverapp.myRecipeDetails
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MyRecipesTest {

    private class FakeMyRecipeDao : MyRecipeDao {
        val rows = MutableStateFlow<List<MyRecipeEntity>>(emptyList())
        private var nextId = 1L

        override fun getAll(): Flow<List<MyRecipeEntity>> =
            rows.map { list -> list.sortedWith(compareByDescending<MyRecipeEntity> { it.updatedAt }.thenByDescending { it.id }) }
        override suspend fun getById(id: Long) = rows.value.firstOrNull { it.id == id }
        override suspend fun insert(recipe: MyRecipeEntity): Long {
            val row = recipe.copy(id = nextId++)
            rows.value = rows.value + row
            return row.id
        }
        override suspend fun update(recipe: MyRecipeEntity) {
            rows.value = rows.value.map { if (it.id == recipe.id) recipe else it }
        }
        override suspend fun deleteById(id: Long) {
            rows.value = rows.value.filter { it.id != id }
        }
    }

    private val brownies = MyRecipeDraft(
        title = "  Grandma's Brownies ",
        category = " Dessert",
        ingredients = listOf(LocalIngredient(" Butter ", " 1/2 cup "), LocalIngredient("", "2 tbsp"), LocalIngredient("Cocoa", "")),
        instructions = "Melt the butter.\n\n   \nStir in the cocoa.  \nBake for 25 minutes."
    )

    @Test
    fun aRecipeOnlyNeedsAName() {
        assertFalse(MyRecipeDraft().canSave)
        assertFalse(MyRecipeDraft(title = "   ").canSave)
        assertTrue(MyRecipeDraft(title = "Toast").canSave)
    }

    @Test
    fun savingTidiesTheDraft() {
        val clean = brownies.cleaned()
        assertEquals("Grandma's Brownies", clean.title)
        assertEquals("Dessert", clean.category)
        // The row with only an amount is dropped; a name without an amount is kept
        assertEquals(listOf(LocalIngredient("Butter", "1/2 cup"), LocalIngredient("Cocoa", "")), clean.ingredients)
        assertEquals("Melt the butter.\nStir in the cocoa.\nBake for 25 minutes.", clean.instructions)
        assertEquals(3, instructionSteps(clean.instructions).size)
    }

    @Test
    fun addEditAndDelete() = runBlocking {
        val dao = FakeMyRecipeDao()
        val repo = MyRecipeRepository(dao)

        val added = repo.save(id = null, draft = brownies, now = 100)!!
        assertEquals("Grandma's Brownies", repo.recipes.first().single().title)

        val edited = repo.save(id = added.id, draft = MyRecipeDraft.from(added).copy(title = "Fudge Brownies"), now = 200)!!
        assertEquals(added.id, edited.id)
        assertEquals(100, edited.createdAt)
        assertEquals(200, edited.updatedAt)
        assertEquals("Fudge Brownies", repo.recipes.first().single().title)

        repo.delete(added.id)
        assertTrue(repo.recipes.first().isEmpty())
    }

    @Test
    fun nothingIsSavedWithoutANameOrOverADeletedRecipe() = runBlocking {
        val dao = FakeMyRecipeDao()
        val repo = MyRecipeRepository(dao)

        assertNull(repo.save(id = null, draft = MyRecipeDraft(title = " ")))
        assertNull(repo.save(id = 99, draft = brownies))
        assertTrue(dao.rows.value.isEmpty())
    }

    @Test
    fun newestEditedFirst() = runBlocking {
        val repo = MyRecipeRepository(FakeMyRecipeDao())
        val chili = repo.save(null, MyRecipeDraft(title = "Chili"), now = 100)!!
        repo.save(null, MyRecipeDraft(title = "Soup"), now = 200)
        repo.save(chili.id, MyRecipeDraft(title = "Chili"), now = 300)
        assertEquals(listOf("Chili", "Soup"), repo.recipes.first().map { it.title })
    }

    @Test
    fun opensOnTheRecipeScreenWithItsOwnId() {
        val recipe = MyRecipeEntity(id = 7, title = "Chili", ingredients = listOf(LocalIngredient("Beans", "1 can")))
        val shown = recipe.toFavoriteEntity()
        assertEquals(myRecipeMealId(7), shown.mealId)
        assertEquals(7L, myRecipeIdOf(shown.mealId))
        assertEquals(1, shown.ingredients.size)
        // TheMealDB ids never look like ours
        assertNull(myRecipeIdOf("52772"))
    }

    @Test
    fun listDetails() {
        val recipe = MyRecipeEntity(
            title = "Brownies", category = "Dessert",
            ingredients = listOf(LocalIngredient("Butter", "")), instructions = "Melt.\nBake."
        )
        assertEquals("Dessert · 1 ingredient · 2 steps", myRecipeDetails(recipe))
        assertEquals("0 ingredients", myRecipeDetails(MyRecipeEntity(title = "Toast")))
    }

    // --- Search ---

    private val soup = MyRecipeEntity(
        id = 1, title = "Mom's Chicken Soup", category = "Soup",
        ingredients = listOf(LocalIngredient("Chicken thighs", "2"), LocalIngredient("Carrots", "3"), LocalIngredient("Rice", "1 cup"))
    )
    private val cake = MyRecipeEntity(
        id = 2, title = "Lemon Cake", category = "Dessert",
        ingredients = listOf(LocalIngredient("Eggs", "3"), LocalIngredient("Lemon", "1"), LocalIngredient("Flour", "2 cups"))
    )
    private val friedRice = MyRecipeEntity(
        id = 3, title = "Fried Rice", category = "Side",
        ingredients = listOf(LocalIngredient("Rice", "2 cups"), LocalIngredient("Eggs", "2"), LocalIngredient("Peas", ""))
    )
    private val all = listOf(soup, cake, friedRice)

    private fun titles(query: String) = MyRecipeRepository.matching(all, query).map { it.title }

    @Test
    fun searchFindsNamesCategoriesAndIngredients() {
        assertEquals(listOf("Mom's Chicken Soup"), titles("chicken"))
        assertEquals(listOf("Mom's Chicken Soup"), titles("CHICKEN soup"))
        assertEquals(listOf("Lemon Cake"), titles("lemon"))
        assertEquals(listOf("Fried Rice", "Mom's Chicken Soup"), titles("rice"))   // name match first
        assertTrue(titles("pizza").isEmpty())
        assertTrue(titles("   ").isEmpty())
    }

    @Test
    fun mealTypeSearchUsesTheCategory() {
        assertEquals(listOf("Lemon Cake"), titles("Dessert"))
    }

    @Test
    fun ingredientListSearchRanksByHowManyAreUsed() {
        // From "You can make...": eggs + rice -> Fried Rice uses both, the others one each
        assertEquals("Fried Rice", titles("eggs, rice").first())
        assertEquals(3, titles("egg, rice").size)
    }
}

package com.scampy_hippos.deals.data.repository

import com.scampy_hippos.deals.data.database.MyRecipeDao
import com.scampy_hippos.deals.data.model.MyRecipeDraft
import com.scampy_hippos.deals.data.model.MyRecipeEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/** Recipes the user wrote themselves. Stored on the phone only - nothing is uploaded. */
class MyRecipeRepository @Inject constructor(
    private val dao: MyRecipeDao
) {

    /** Most recently edited first. */
    val recipes: Flow<List<MyRecipeEntity>> = dao.getAll()

    suspend fun get(id: Long): MyRecipeEntity? = dao.getById(id)

    /**
     * Saves [draft] as a new recipe, or over recipe [id] when editing. Returns the saved recipe,
     * or null if the draft has no name (or the recipe being edited was deleted meanwhile).
     */
    suspend fun save(id: Long?, draft: MyRecipeDraft, now: Long = System.currentTimeMillis()): MyRecipeEntity? {
        val clean = draft.cleaned()
        if (!clean.canSave) return null

        if (id == null) {
            val recipe = MyRecipeEntity(
                title = clean.title,
                category = clean.category,
                ingredients = clean.ingredients,
                instructions = clean.instructions,
                createdAt = now,
                updatedAt = now
            )
            return recipe.copy(id = dao.insert(recipe))
        }

        val existing = dao.getById(id) ?: return null
        val updated = existing.copy(
            title = clean.title,
            category = clean.category,
            ingredients = clean.ingredients,
            instructions = clean.instructions,
            updatedAt = now
        )
        dao.update(updated)
        return updated
    }

    suspend fun delete(id: Long) = dao.deleteById(id)
}

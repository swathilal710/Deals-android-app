package com.scampy_hippos.deals.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

// A clean model representing a structured ingredient pairing
data class LocalIngredient(
    val name: String,
    val measure: String
)

@Entity(tableName = "favorite_recipes")
data class FavoriteRecipeEntity(
    @PrimaryKey val mealId: String,
    val title: String,
    val thumbnail: String,
    val category: String,
    val area: String,
    val instructions: String,
    val ingredients: List<LocalIngredient>, // Converted via TypeConverter below
    val savedAtTimestamp: Long = System.currentTimeMillis()
)

// Converts the List<LocalIngredient> to a JSON String so SQLite can save it
class RecipeTypeConverters {
    private val gson = Gson()

    @TypeConverter
    fun fromIngredientList(ingredients: List<LocalIngredient>?): String {
        return gson.toJson(ingredients ?: emptyList<LocalIngredient>())
    }

    @TypeConverter
    fun toIngredientList(data: String?): List<LocalIngredient> {
        if (data.isNullOrEmpty()) return emptyList()
        val listType = object : TypeToken<List<LocalIngredient>>() {}.type
        return gson.fromJson(data, listType)
    }
}

// Extension function to transform a Network API Meal into a Local DB Room Entity
fun Meal.toFavoriteEntity(): FavoriteRecipeEntity {
    val localIngredients = mutableListOf<LocalIngredient>()

    // Loop through the 20 possible indexed ingredient pairs cleanly using reflection safely
    for (i in 1..20) {
        try {
            val ingredientField = this::class.java.getDeclaredField("strIngredient$i").apply { isAccessible = true }
            val measureField = this::class.java.getDeclaredField("strMeasure$i").apply { isAccessible = true }

            val ingredient = ingredientField.get(this) as? String
            val measure = measureField.get(this) as? String

            if (!ingredient.isNullOrBlank()) {
                localIngredients.add(
                    LocalIngredient(
                        name = ingredient.trim(),
                        measure = measure?.trim() ?: ""
                    )
                )
            }
        } catch (e: NoSuchFieldException) {
            // Fallback if fields aren't declared matching the exact name string
            continue
        }
    }

    return FavoriteRecipeEntity(
        mealId = this.idMeal,
        title = this.strMeal,
        thumbnail = this.strMealThumb,
        category = "Unknown", // Fixed: Set to placeholder since strCategory is not in your Meal class
        area = "Unknown",     // Fixed: Set to placeholder since strArea is not in your Meal class
        instructions = this.strInstructions,
        ingredients = localIngredients
    )
}



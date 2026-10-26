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
    return FavoriteRecipeEntity(
        mealId = this.idMeal,
        title = this.strMeal,
        thumbnail = this.strMealThumb,
        category = this.strCategory?.takeIf { it.isNotBlank() } ?: "Unknown",
        area = this.strArea?.takeIf { it.isNotBlank() } ?: "Unknown",
        instructions = this.strInstructions,
        ingredients = this.ingredients
    )
}



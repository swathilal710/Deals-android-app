package com.scampy_hippos.deals.data.model

data class MealResponse(
    val meals: List<Meal>?
)

data class Meal(
    val idMeal: String,
    val strMeal: String,       // Recipe Title
    val strInstructions: String, // Step-by-step instructions
    val strMealThumb: String,   // Image URL
    val strYoutube: String?,     // Video Link
    val strCategory: String?,   // Keep it here!
    val strArea: String?
)